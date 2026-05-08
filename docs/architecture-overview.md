# Architecture Overview

Back to [Documentation Index](./index.md)

## System Summary

This is a single-activity Android app with Compose navigation and feature modules. AR rendering is isolated behind the `:core:ar` boundary so UI, domain logic, and data layers stay replaceable.

## Layering Model

- `feature:*`: Compose UI + ViewModels
- `domain:*`: use cases and deterministic orchestration
- `data:*`: repositories, Room, DataStore, WorkManager, location provider
- `core:*`: shared models, AR engine boundary, media, navigation, design system, test utilities
- `app`: entrypoint, navigation graph wiring, dependency assembly

## Runtime Flow

```mermaid
flowchart TD
    heritageApp[HeritageApp] --> syncEntrypoint[SyncEntrypoint]
    heritageApp --> mainActivity[MainActivity]
    mainActivity --> appNavGraph[AppNavGraph]
    appNavGraph --> featureScreens[feature Modules]
    featureScreens --> domainUseCases[domain Modules]
    domainUseCases --> dataRepositories[data Modules]
    featureScreens --> arBoundary[core:ar ArEngine]
    dataRepositories --> roomDb[Room ContentDatabase]
    dataRepositories --> dataStore[DataStore Preferences]
    syncEntrypoint --> workManager[WorkManager AssetDownloadWorker]
```

## Key Architectural Decisions

- Recognition flow is deterministic and content-authored.
- AR is optional; non-AR experiences remain available on unsupported devices.
- Geospatial checks combine permissions, API key readiness, device/location quality, and VPS constraints.
- Offline capability uses Room metadata + asset cache download policies.

## Entry Points

| Entry | File |
|---|---|
| Application bootstrap | `app/src/main/java/com/heritage/app/HeritageApp.kt` |
| Activity UI host | `app/src/main/java/com/heritage/app/MainActivity.kt` |
| App navigation | `app/src/main/java/com/heritage/app/navigation/AppNavGraph.kt` |
| Android manifest | `app/src/main/AndroidManifest.xml` |

## External Integrations

- ARCore (`com.google.ar:core`)
- Maps SDK via Maps Compose (`com.google.maps.android:maps-compose`)
- ML Kit (barcode/image-label/object detection)
- CameraX

## To Be Confirmed

- Whether `:feature:discover` is intended for near-term app integration (module is included in Gradle settings but not wired into `app` dependencies).
