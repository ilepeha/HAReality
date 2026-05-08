# Testing Strategy And Standards

Back to [Documentation Index](./index.md)

## Purpose

Define a consistent testing taxonomy for this Android project so changes are validated at the right layer with predictable cost and reliability.

## Test Taxonomy

## Unit Tests (`src/test/java`)

Use for:

- Pure domain/use-case behavior.
- ViewModel state transitions and event handling.
- Mapping/formatting/validation logic.
- Deterministic recognition rules and fallback decisions.

Must avoid:

- Android framework dependencies.
- Real network, filesystem, sensors, camera, or AR runtime.

## Integration Tests (`src/test/java` or `src/androidTest/java`)

Use for:

- Room repository contracts and migrations.
- DataStore behavior and account/session scoping.
- WorkManager worker/result mapping and retry semantics.
- Module boundaries where two or more components interact.

Rule:

- Prefer JVM integration if Android APIs are not required.
- Use instrumentation integration only when Android runtime is required.

## Instrumentation Smoke Tests (`src/androidTest/java`)

Use for:

- High-value navigation flows.
- Critical Compose surface contracts.
- End-to-end smoke behavior around core user journeys.

Must avoid:

- Broad UI snapshot assertions for minor styling.
- Long, brittle scripts that duplicate lower-level test coverage.

## PR Expectations

- Every behavioral change includes tests at the lowest effective layer.
- Bug fixes include a regression test that fails before the fix.
- If no test is added, PR description must explain why.
- Keep PR checks green for:
  - `testDebugUnitTest`
  - `:app:assembleDebug`
  - Required smoke connected tests in CI

## Release-Blocking Suite

Treat these test groups as release-blocking:

- Auth/session isolation tests.
- Deterministic recognition/fallback tests.
- Room migration tests.
- Critical navigation smoke tests.

See [Regression Governance](./regression-governance.md) for ownership and flaky handling.

## Naming And Layout Conventions

- File naming: `*Test.kt` (single behavior family per test class).
- Method naming: descriptive, behavior-first, e.g. `returnsWeakWhenHeadingConfidenceIsLow`.
- Co-locate test fixtures/fakes near test package unless shared globally; put global helpers in `core/testing`.

## Test Data Rules

- Use explicit factory helpers for repeatable fixtures.
- Keep one “minimal valid” fixture and override only fields needed by each case.
- Avoid random values unless randomness is the behavior under test.
