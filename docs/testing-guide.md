# Testing Guide

Back to [Documentation Index](./index.md)

For taxonomy and PR standards, see [Testing Strategy And Standards](./testing-strategy.md).
For release-blocking ownership and flaky handling, see [Regression Governance](./regression-governance.md).

## Test Types In Repository

| Type | Location Pattern | Notes |
|---|---|---|
| JVM unit tests | `**/src/test/java/**/*.kt` | 24 files currently present |
| Instrumentation tests | `**/src/androidTest/java/**/*.kt` | 3 files currently present |
| Benchmark scaffold | `benchmark/` | Benchmark module exists; benchmark test coverage appears minimal |

## Main Commands

### All debug unit tests

```bash
./gradlew testDebugUnitTest --stacktrace
```

### Focused module unit tests

```bash
./gradlew :data:content:testDebugUnitTest \
  :data:assets:testDebugUnitTest \
  :domain:recognition:testDebugUnitTest \
  :domain:story:testDebugUnitTest \
  :feature:arviewer:testDebugUnitTest \
  :feature:settings:testDebugUnitTest
```

### Connected instrumentation tests

```bash
./gradlew :app:connectedDebugAndroidTest :feature:arviewer:connectedDebugAndroidTest
```

### Room migration instrumentation test module

```bash
./gradlew :data:content:connectedDebugAndroidTest
```

## CI Test Matrix

From `.github/workflows/android-ci.yml`:

- Push/PR: `testDebugUnitTest` + `:app:assembleDebug`
- Pull request only: emulator smoke run for `:app` and `:feature:arviewer` connected tests

## AR/Geospatial Validation Notes

- Use physical ARCore-certified devices for reliable AR/geospatial behavior.
- Device readiness checks API key and runtime preconditions but does not replace in-session geospatial accuracy/VPS validation.

## To Be Confirmed

- Whether CI should also run `:data:content:connectedDebugAndroidTest` (migration test).
- Whether benchmark execution should be added to CI once benchmark tests are implemented.
