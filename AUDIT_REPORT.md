# PROJECT AUDIT REPORT

## Project
- **Name:** SLID3
- **Technology:** Native Android application
- **Language/UI:** Kotlin, Jetpack Compose, Material 3
- **Build:** Gradle 8.9, Android Gradle Plugin 8.7.3, Kotlin 2.0.21
- **Entry point:** `MainActivity`
- **SDK/toolchain:** minSdk 26, target/compileSdk 35, Java 17
- **Persistence:** AndroidX DataStore Preferences; no SQL database detected
- **Network/API:** No custom backend. `WeatherRepository` uses the declared `INTERNET` permission to request weather data from the public Open-Meteo HTTPS API. The app also queries installed launcher apps, uses the user-authorized notification-listener service, and opens the portfolio URL in an external browser.
- **Configuration/secrets:** Gradle properties and Android manifest reviewed; no environment-specific secret configuration or known hardcoded credentials found.

## Audit Results

| Severity | Found | Unresolved |
|---|---:|---:|
| Critical | 0 | 0 |
| High | 2 | 0 |
| Medium | 3 | 0 |
| Low | 2 | 0 |

### Findings and fixes

1. **High — Latest overwrite did not compile.** The alpha-bubble animation was invoked from an invalid Compose scope, and media transport callbacks were passed positionally into a Boolean parameter. Wrapped the animation in a `Column` scope and used named callback arguments.
2. **High — API 27 display-cutout attribute in base resources caused a lint build error with minSdk 26.** Moved the theme override into `values-v27`.
3. **Medium — All Apps category selection was missing in list mode.** Restored category chips and filtering; the regression assertion passes.
4. **Medium — Backup was enabled and data-extraction rules were not referenced by the manifest.** Disabled backup and connected the existing extraction rules.
5. **Medium — DOM XSS in the web demo's imported category metadata.** Escaped category values at HTML-rendering sinks and added a regression test for an HTML payload.
6. **Low — Activity Back/Home callbacks were stored in static companion properties.** Changed them to Activity instance properties.
7. **Low — Portfolio URL was misspelled in the external link.** Corrected the URL.

The overwrite at commit `373a322` introduced compile failures and regressed backup protection and list-category filtering. It also placed an API 27 theme attribute in the base resource. These were corrected before the final successful build.

### Other checks
- Android manifest disables backup and references data-extraction exclusions.
- Notification listener binding permission is declared; enabling notification access remains a user action.
- `QUERY_ALL_PACKAGES` is used for launcher app discovery. This broad visibility permission is functionally relevant but should be checked against distribution-store policy.
- The repository has no declared Android unit/instrumentation test sources.
- Android lint reports **15 warnings, 0 errors**: seven dependency-version notices, three Compose modifier-parameter warnings, two resource-reflection warnings, and three icon/resource metadata warnings. Kotlin compilation reports deprecated Compose icon usages.

## Security Review

| # | Severity | File | Lines | Finding | Status |
|---|---|---|---|---|---|
| 1 | MEDIUM | `demo/slid3_launcher_prototype.html` | 4389, 4396, 4483-4485, 4561, 5658, 6785 | Imported category name could reach `innerHTML` without escaping (DOM XSS) | Fixed; escaping regression test passes |

The scoped security review reported no additional exploitable vulnerability in the reviewed Android source, build configuration, dependency declarations, workflow, or demo. The later ZIP update enabled backup without applying its exclusions; that regression was fixed. The notification listener deliberately displays notification contents locally and requires explicit Android user authorization.

## Debugging and Optimization
- **Bugs/build regressions found after ZIP update:** Kotlin regex compile failure, API-level lint error, category list filtering, backup configuration, demo category-import DOM XSS, Activity callback retention, and portfolio URL typo.
- **Bugs fixed:** all listed issues.
- Existing wallpaper null-safety and periodic clock-refresh behavior were reviewed; no new changes were needed.
- No performance changes were made without a measurable safe optimization target.

## Testing
- Node static/regression checks: **11 passed, 0 failed** (`node --test tests/audit-static.test.js`).
- Gradle `test`: task succeeded, but debug/release unit-test tasks were `NO-SOURCE` (no Android unit tests exist).
- Android lint: completed with **15 warnings, 0 errors**.
- Device/emulator UI or runtime smoke test: **not run**; `adb` is not installed.

## Remaining Risks and Release Readiness
- Release APK is unsigned; production distribution requires an owner-controlled signing configuration and keystore. No signing secret was added.
- No device/emulator smoke test or Android unit/instrumentation suite is available in this environment.
- `QUERY_ALL_PACKAGES` distribution policy should be reviewed before publishing.
- Lint warnings remain; dependency upgrades were not attempted because they require a compatibility review.

## Final Status
**PARTIAL** — corrected source based on checked-out commit `373a322` passes static checks, lint, and debug/release builds. **Not release-ready** until production signing and device-level smoke testing are completed.
