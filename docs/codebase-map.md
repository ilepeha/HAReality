# Codebase Map

Back to [Documentation Index](./index.md)

## Top-Level Structure

| Path | Purpose |
|---|---|
| `app/` | Android application module, manifest, navigation host |
| `benchmark/` | Android benchmark test module scaffold |
| `core/` | Shared core modules (AR, models, design system, navigation, testing) |
| `data/` | Persistence, repositories, asset downloading, location provider |
| `domain/` | Business logic and use cases |
| `feature/` | Feature UI and viewmodels |
| `sync/` | Background prefetch scheduling |

## Included Gradle Modules

From `settings.gradle.kts`:

- `:app`
- `:core:common`, `:core:model`, `:core:designsystem`, `:core:ar`, `:core:media`, `:core:navigation`, `:core:testing`
- `:data:content`, `:data:assets`, `:data:location`
- `:domain:recognition`, `:domain:story`
- `:feature:home`, `:feature:discover`, `:feature:scanner`, `:feature:arviewer`, `:feature:story`, `:feature:settings`
- `:sync`
- `:benchmark`

## Important Files

| File | Why It Matters |
|---|---|
| `README.md` | Product and engineering runbook |
| `app/build.gradle.kts` | App build settings, secret resolution, manifest placeholders |
| `app/src/main/AndroidManifest.xml` | Permissions, API metadata, app/activity wiring |
| `gradle/libs.versions.toml` | Dependency and plugin version catalog |
| `.github/workflows/android-ci.yml` | CI execution for tests/build and PR instrumentation smoke |
| `data/content/.../ContentDatabase.kt` | Room schema root |
| `data/content/schemas/...` | Exported Room schema versions |

## Feature Surface Map

- Home and navigation surfaces: `feature/home`
- AR viewer flow: `feature/arviewer`
- Story details: `feature/story`
- QR scanner surface: `feature/scanner`
- Device readiness: `feature/settings`
