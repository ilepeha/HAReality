# Environment Operations

Back to [Documentation Index](./index.md)

## Environment Model

- `dev`: rapid iteration, internal smoke validation
- `stage`: release candidate validation, regression and rollout rehearsal
- `prod`: user-facing release channel

## Build Variants

The app defines environment flavors in `app/build.gradle.kts`:

- `dev`
- `stage`
- `prod`

Each flavor resolves environment-scoped keys first, then falls back to shared keys.

## Environment-Scoped Secret Names

- ARCore:
  - `HERITAGE_ARCORE_API_KEY_DEV`
  - `HERITAGE_ARCORE_API_KEY_STAGE`
  - `HERITAGE_ARCORE_API_KEY_PROD`
- Maps:
  - `HERITAGE_MAPS_API_KEY_DEV`
  - `HERITAGE_MAPS_API_KEY_STAGE`
  - `HERITAGE_MAPS_API_KEY_PROD`

Equivalent `local.properties` / `secrets.properties` keys are supported:

- `ARCORE_API_KEY_DEV`, `ARCORE_API_KEY_STAGE`, `ARCORE_API_KEY_PROD`
- `MAPS_API_KEY_DEV`, `MAPS_API_KEY_STAGE`, `MAPS_API_KEY_PROD`

## Deployment Gate

Use `validateProdSecrets` before production assembly/deploy:

```bash
./gradlew :app:validateProdSecrets
```

## Rollback Baseline

1. Stop current rollout for impacted environment.
2. Redeploy last known-good artifact for that environment.
3. Re-point traffic/channel to previous stable release if needed.
4. Verify smoke checks:
   - app start
   - maps load
   - AR availability check
5. Open incident task with root cause and remediation owner.
