# Developer Guide

Back to [Documentation Index](./index.md)

## Day-To-Day Workflow

1. Build and run:
   - `./gradlew :app:assembleDebug`
2. Run unit tests:
   - `./gradlew testDebugUnitTest`
3. Run targeted module tests while developing.

## Coding Structure

- Keep UI behavior in feature modules (`feature:*`) using ViewModels + immutable UI state.
- Keep business rules in domain use cases (`domain:*`).
- Keep persistence/integration logic in data modules (`data:*`).
- Keep AR SDK-specific details behind `:core:ar`.

## Navigation And Entry

- App starts in `MainActivity` and renders `AppNavGraph`.
- Routes are centralized in `core/navigation`.

## Data And State

- Room database: `ContentDatabase` in `data/content`.
- Preferences: DataStore-backed `UserPreferencesStore`.
- Sync/prefetch: WorkManager via `SyncEntrypoint`.

## Local Secrets

- Use `local.properties` or `secrets.properties` for local API keys.
- Do not commit real keys; both files are ignored.

## Recommended Local Commands

```bash
./gradlew :app:assembleDebug
./gradlew testDebugUnitTest
./gradlew :feature:home:testDebugUnitTest
./gradlew :feature:arviewer:connectedDebugAndroidTest
```

## To Be Confirmed

- Preferred branching and merge policy (not enforced in repository files).
- Required local static analysis commands beyond Gradle defaults.
