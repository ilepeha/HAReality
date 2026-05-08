# New Developer Onboarding

Back to [Documentation Index](./index.md)

## Day 1 Objectives

- Build and run the app locally.
- Understand module boundaries.
- Run unit tests and at least one connected test.
- Validate secret/key setup path.

## Step-By-Step

1. Read:
   - `README.md`
   - [Getting Started](./getting-started.md)
   - [Architecture Overview](./architecture-overview.md)
2. Build:
   - `./gradlew :app:assembleDebug`
3. Run tests:
   - `./gradlew testDebugUnitTest`
4. Optional local keys for AR/maps:
   - configure `ARCORE_API_KEY` and `MAPS_API_KEY` locally
5. Open app and follow smoke path in `README.md`.

## What To Learn First In Code

- App startup and navigation:
  - `app/src/main/java/com/heritage/app/HeritageApp.kt`
  - `app/src/main/java/com/heritage/app/MainActivity.kt`
  - `app/src/main/java/com/heritage/app/navigation/AppNavGraph.kt`
- Data layer:
  - `data/content/.../ContentDatabase.kt`
  - `data/content/.../ContentDataModule.kt`
- AR readiness:
  - `core/ar/.../ArReadinessChecker.kt`

## First Good Issues (Typical)

- Improve test coverage in a feature module.
- Add docs for a recently changed flow.
- Add small UX fallback improvements in map/camera flows.

## To Be Confirmed

- Team onboarding owner and mentorship rotation are not defined in repository files.
